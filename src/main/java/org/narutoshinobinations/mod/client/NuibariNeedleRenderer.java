package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.narutoshinobinations.mod.NuibariNeedleEntity;

/**
 * Thrown Nuibari: the sword itself, point first along its flight, and its thread: a fine line from the wielder's
 * left hand through each one it has sewn to the eye of the needle. The thread is drawn as two crossed hair-thin
 * ribbons, so it reads as a wire from any side and does not grow fat when near.
 */
public final class NuibariNeedleRenderer extends EntityRenderer<NuibariNeedleEntity> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    public NuibariNeedleRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(NuibariNeedleEntity needle, Frustum frustum, double x, double y, double z) {
        return true;   // the thread can cross the screen while the needle itself is out of sight
    }

    @Override
    public void render(NuibariNeedleEntity needle, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 here = needle.getPosition(partial);
        float yRot = Mth.rotLerp(partial, needle.yRotO, needle.getYRot()), xRot = Mth.lerp(partial, needle.xRotO, needle.getXRot());
        // the sword: its model's blade runs up +y; turn it to point along the flight
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yRot));
        pose.mulPose(Axis.XP.rotationDegrees(90 + xRot));   // xRot is minus the pitch (NuibariNeedleEntity#face)
        pose.translate(0, -0.55, 0);   // the point leads, the eye trails behind
        Minecraft.getInstance().getItemRenderer().renderStatic(needle.stack(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, needle.level(), needle.getId());
        pose.popPose();

        // the thread: hand -> each sewn one -> the needle's eye
        List<Vec3> points = new ArrayList<>();
        if (needle.owner() instanceof LivingEntity owner) points.add(leftHand(owner, partial));
        for (int id : needle.sewnIds()) {
            Entity e = needle.level().getEntity(id);
            if (e != null) points.add(e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0));
        }
        float pitch = -xRot * Mth.DEG_TO_RAD, turn = yRot * Mth.DEG_TO_RAD;
        Vec3 dir = new Vec3(Mth.sin(turn) * Mth.cos(pitch), Mth.sin(pitch), Mth.cos(turn) * Mth.cos(pitch));
        points.add(here.subtract(dir.scale(0.55)));
        VertexConsumer wire = buffers.getBuffer(RenderType.entitySolid(WHITE));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 1; i < points.size(); i++) {
            ribbon(wire, m, n, points.get(i - 1).subtract(here), points.get(i).subtract(here), light);
        }
        super.render(needle, yaw, partial, pose, buffers, light);
    }

    /** Where the wielder's left hand is, near enough: beside the hip, a little forward. */
    private static Vec3 leftHand(LivingEntity owner, float partial) {
        float body = Mth.rotLerp(partial, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        HumanoidArm off = owner.getMainArm().getOpposite();
        double side = off == HumanoidArm.LEFT ? 0.38 : -0.38;
        Vec3 at = owner.getPosition(partial);
        return at.add(Math.cos(body) * side - Math.sin(body) * 0.25, 0.75, Math.sin(body) * side + Math.cos(body) * 0.25);
    }

    private static void ribbon(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 a, Vec3 b, int light) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-6) return;
        Vec3 up = Math.abs(d.normalize().y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 s1 = d.cross(up).normalize().scale(0.018), s2 = d.cross(s1).normalize().scale(0.018);
        for (Vec3 s : new Vec3[] {s1, s2}) {
            quad(c, m, n, a.subtract(s), a.add(s), b.add(s), b.subtract(s), light);
            quad(c, m, n, b.subtract(s), b.add(s), a.add(s), a.subtract(s), light);   // and its back
        }
    }

    private static void quad(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int light) {
        for (Vec3 p : new Vec3[] {p0, p1, p2, p3}) {
            c.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(225, 228, 238, 255).uv(0.5F, 0.5F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(NuibariNeedleEntity needle) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
