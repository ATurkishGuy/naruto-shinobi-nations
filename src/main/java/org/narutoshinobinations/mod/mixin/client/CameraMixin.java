package org.narutoshinobinations.mod.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.AsenaWolfEntity;
import org.narutoshinobinations.mod.BijuuType;
import org.narutoshinobinations.mod.ClayMountEntity;
import org.narutoshinobinations.mod.ModClientConfig;
import org.narutoshinobinations.mod.SusanooEntity;
import org.narutoshinobinations.mod.client.ClanScreenOverlay;
import org.narutoshinobinations.mod.client.ClientChakraWalkVisualData;
import org.narutoshinobinations.mod.client.ClientBijuuData;
import org.narutoshinobinations.mod.client.SusanooRenderer;
import org.narutoshinobinations.mod.client.AvatarViewState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    private double narutoShinobiNations$bijuuZoom = 4.0D;

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    public abstract Vec3 getPosition();

    @Inject(method = "setup", at = @At("HEAD"))
    private void narutoShinobiNations$prepareBijuuCameraDistance(
            net.minecraft.world.level.BlockGetter level,
            Entity entity,
            boolean detached,
            boolean mirrored,
            float partialTick,
            CallbackInfo callback
    ) {
        narutoShinobiNations$bijuuZoom = 4.0D;
        if (!detached) return;
        Entity avatar=AvatarViewState.avatar(entity);
        if(avatar!=null){narutoShinobiNations$bijuuZoom=AvatarViewState.zoom(avatar);return;}
        if (entity.getVehicle() instanceof ClayMountEntity mount && (mount.kind().equals(ClayMountEntity.TULPAR) || mount.kind().equals(ClayMountEntity.HUT) || mount.kind().equals(ClayMountEntity.BARQUE))) {
            narutoShinobiNations$bijuuZoom = 7.0D;
            return;
        }
        if (entity instanceof LivingEntity owner && !entity.level().getEntitiesOfClass(AsenaWolfEntity.class,
                entity.getBoundingBox().inflate(3), wolf -> wolf.isOwnedBy(owner)).isEmpty()) {   // he is the wolf now
            narutoShinobiNations$bijuuZoom = 10.0D;
            return;
        }
        ClientBijuuData.State bijuu = narutoShinobiNations$findControlledBijuu(entity);
        if (bijuu != null && bijuu.activeStage() == 4) {
            narutoShinobiNations$bijuuZoom = legacyBijuuThirdPersonDistance(bijuu.type());
        }
    }

    /** Lets vanilla's eight-ray collision test place the enlarged third-person camera safely. */
    @ModifyArg(method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"),
            index = 0)
    private double narutoShinobiNations$useBijuuCameraDistance(double vanillaDistance) {
        return Math.max(vanillaDistance, narutoShinobiNations$bijuuZoom);
    }

    /**
     * Raise the camera's collision origin before vanilla casts its eight zoom rays.  Moving it
     * afterwards made the collision result valid for the player's feet but invalid for a Bijuu's
     * shoulder height, which is why the view jumped into trees, hills, and occasionally the model.
     */
    @Inject(method = "setup",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D",
                    shift = At.Shift.BEFORE))
    private void narutoShinobiNations$raiseBijuuCollisionOrigin(
            net.minecraft.world.level.BlockGetter level,
            Entity entity,
            boolean detached,
            boolean mirrored,
            float partialTick,
            CallbackInfo callback
    ) {
        if (!detached) return;
        Entity avatar=AvatarViewState.avatar(entity);
        if(avatar!=null){
            Vec3 anchor=AvatarViewState.anchor(avatar,entity,partialTick,true);
            setPosition(anchor.x,anchor.y,anchor.z);return;
        }
        ClientBijuuData.State bijuu = narutoShinobiNations$findControlledBijuu(entity);
        if (bijuu == null) return;

        double yOffset = legacyBijuuCameraOffset(bijuu);
        if (Math.abs(yOffset) > 0.001D) {
            Vec3 cameraPosition = getPosition();
            setPosition(cameraPosition.x, cameraPosition.y + yOffset, cameraPosition.z);
        }
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void narutoShinobiNations$adjustFirstPersonCamera(
            net.minecraft.world.level.BlockGetter level,
            Entity entity,
            boolean detached,
            boolean mirrored,
            float partialTick,
            CallbackInfo callback
    ) {
        if(!detached){
            Entity avatar=AvatarViewState.avatar(entity);
            if(avatar!=null){
                Vec3 anchor=AvatarViewState.anchor(avatar,entity,partialTick,false);
                setPosition(anchor.x,anchor.y,anchor.z);return;
            }
        }
        if (!detached && ModClientConfig.WALL_CAMERA_ROTATION.get()) {
            Direction wall = ClientChakraWalkVisualData.get(entity.getUUID());
            if (wall != null) {
                float blend = Mth.clamp(ClanScreenOverlay.wallCameraBlend(), 0.0F, 1.0F);
                if (blend > 0.001F) {
                    double eyeHeight = entity.getEyeHeight();
                    double baseX = Mth.lerp(partialTick, entity.xo, entity.getX());
                    double baseY = Mth.lerp(partialTick, entity.yo, entity.getY());
                    double baseZ = Mth.lerp(partialTick, entity.zo, entity.getZ());

                    setPosition(
                            baseX - wall.getStepX() * eyeHeight * blend,
                            baseY + eyeHeight * (1.0F - blend) - wall.getStepY() * eyeHeight * blend,
                            baseZ - wall.getStepZ() * eyeHeight * blend
                    );
                }
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (!detached
                && minecraft.player != null
                && minecraft.level != null
                && entity == minecraft.player) {
            ClientBijuuData.State bijuu = narutoShinobiNations$findControlledBijuu(entity);
            if (bijuu != null) {
                double yOffset = legacyBijuuCameraOffset(bijuu);
                if (Math.abs(yOffset) > 0.001D) {
                    Vec3 cameraPosition = getPosition();
                    setPosition(cameraPosition.x, cameraPosition.y + yOffset, cameraPosition.z);
                }
            }
        }

        if (detached
                || minecraft.player == null
                || minecraft.level == null
                || entity != minecraft.player
                || !minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }

        SusanooEntity susanoo = minecraft.level.getEntitiesOfClass(
                        SusanooEntity.class,
                        entity.getBoundingBox().inflate(20.0D),
                        candidate -> candidate.isOwnedBy(entity)
                ).stream()
                .findFirst()
                .orElse(null);
        if (susanoo == null) {
            return;
        }

        Vec3 cameraPosition = getPosition();
        setPosition(
                cameraPosition.x,
                cameraPosition.y + SusanooRenderer.playerVisualOffset(susanoo.visualStage()),
                cameraPosition.z
        );
    }

    /** Exact camera-height adjustments used by the 1.7.10 Bijuu renderer. */
    private static double legacyBijuuCameraOffset(ClientBijuuData.State bijuu) {
        BijuuType type = bijuu.type();
        return switch (bijuu.activeStage()) {
            case 2 -> type == BijuuType.JUUBI ? 2.4D : -0.8D;
            case 3 -> type == BijuuType.JUUBI ? 2.4D : -0.4D;
            case 4 -> switch (type) {
                case SHUKAKU -> 8.0D;
                case MATATABI, KURAMA -> 4.0D;
                case ISOBU -> 2.5D;
                case SON_GOKU -> 7.5D;
                case KOKUO -> 4.5D;
                case SAIKEN -> 6.0D;
                case CHOMEI -> 10.0D;
                case GYUKI -> 7.0D;
                case JUUBI -> 14.0D;
            };
            default -> 0.0D;
        };
    }

    /** Keeps each full-size beast in frame instead of leaving vanilla's camera inside its torso. */
    private static double legacyBijuuThirdPersonDistance(BijuuType type) {
        return switch (type) {
            case SHUKAKU -> 42.0D;
            case MATATABI -> 32.0D;
            case ISOBU -> 36.0D;
            case SON_GOKU -> 30.0D;
            case KOKUO -> 40.0D;
            case SAIKEN -> 30.0D;
            case CHOMEI -> 30.0D;
            case GYUKI -> 34.0D;
            case KURAMA -> 36.0D;
            case JUUBI -> 100.0D;
        };
    }

    private static ClientBijuuData.State narutoShinobiNations$findControlledBijuu(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || entity != minecraft.player) return null;
        ClientBijuuData.State state = ClientBijuuData.get(entity.getId());
        return state != null && state.controlled() && state.type() != null
                && state.activeStage() >= 2 && state.activeStage() <= 4
                ? state : null;
    }
}
