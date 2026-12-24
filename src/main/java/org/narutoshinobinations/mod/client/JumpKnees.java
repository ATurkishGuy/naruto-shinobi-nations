package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Splits the actual skin and armor quads at the knee (and, for the bare-hand combo, at the elbow), retaining their
 * original UVs. A knee folds the shin back, an elbow folds the forearm forward.
 */
public final class JumpKnees {
    private static final float HINGE = 6 / 16F;          // the knee, from the hip
    private static final float ELBOW = 4 / 16F;          // the elbow, from the shoulder pivot (the arm starts 2 above it)
    private static final Map<ModelPart, Float> HINGES = new WeakHashMap<>();
    private static final float SEAM = 0.55F / 16F;
    private static final Map<ModelPart, Float> BENDS = new WeakHashMap<>();
    private static final Map<ModelPart, Mesh> MESHES = new WeakHashMap<>();

    private JumpKnees() {}

    static void apply(PlayerModel<?> model, float right, float left) {
        set(model.rightLeg, right);
        set(model.leftLeg, left);
        set(model.rightPants, right);
        set(model.leftPants, left);
    }

    /** Elbow bends (0 straight, positive folds the forearm forward), skin and sleeves alike. */
    static void applyElbows(PlayerModel<?> model, float right, float left) {
        elbow(model.rightArm, right);
        elbow(model.leftArm, left);
        elbow(model.rightSleeve, right);
        elbow(model.leftSleeve, left);
    }

    public static void copyToArmor(HumanoidModel<?> player, HumanoidModel<?> armor) {
        set(armor.rightLeg, BENDS.getOrDefault(player.rightLeg, 0F));
        set(armor.leftLeg, BENDS.getOrDefault(player.leftLeg, 0F));
        if (BENDS.containsKey(player.rightArm)) elbow(armor.rightArm, -BENDS.get(player.rightArm));
        if (BENDS.containsKey(player.leftArm)) elbow(armor.leftArm, -BENDS.get(player.leftArm));
    }

    public static void clearArmor(HumanoidModel<?> armor) {
        set(armor.rightLeg, 0);
        set(armor.leftLeg, 0);
        set(armor.rightArm, 0);
        set(armor.leftArm, 0);
    }

    /** The bend set on a part this frame (a knee: positive folds back; an arm: minus the elbow fold). */
    static float bend(ModelPart part) {
        return BENDS.getOrDefault(part, 0F);
    }

    private static void elbow(ModelPart part, float bend) {
        HINGES.put(part, ELBOW);
        set(part, -bend);
    }

    private static void set(ModelPart part, float angle) {
        if (Math.abs(angle) > 0.001F) BENDS.put(part, angle);
        else BENDS.remove(part);
    }

    public static boolean render(ModelPart part, PoseStack stack, VertexConsumer sink, int light, int overlay,
                                 float red, float green, float blue, float alpha) {
        Float bend = BENDS.get(part);
        if (bend == null || !part.visible || part.skipDraw) return false;
        float hinge = HINGES.getOrDefault(part, HINGE);
        Mesh mesh = MESHES.computeIfAbsent(part, p -> split(p, hinge));
        if (mesh.upper().isEmpty()) return false;

        stack.pushPose();
        try {
            part.translateAndRotate(stack);
            draw(mesh.upper(), stack.last(), sink, light, overlay, red, green, blue, alpha);
            stack.translate(0, hinge, 0);
            stack.mulPose(Axis.XP.rotation(bend));
            stack.translate(0, -hinge, 0);
            draw(mesh.lower(), stack.last(), sink, light, overlay, red, green, blue, alpha);
        } finally {
            stack.popPose();
        }
        return true;
    }

    private record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        Vertex at(float plane) {
            return new Vertex(x, plane, z, u, v, nx, ny, nz);
        }

        Vertex cut(Vertex opposite, float plane) {
            float fraction = (plane - y) / (opposite.y - y);
            return new Vertex(x, plane, z, u + (opposite.u - u) * fraction,
                    v + (opposite.v - v) * fraction, nx, ny, nz);
        }
    }

    private record Mesh(List<Vertex> upper, List<Vertex> lower) {}

    private static Mesh split(ModelPart part, float HINGE) {
        var source = new ArrayList<Vertex>();
        var identity = new PoseStack().last();
        var capture = new VertexCapture(source);
        part.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (path.isEmpty()) cube.compile(identity, capture, 0, 0, 1, 1, 1, 1);
        });

        var upper = new ArrayList<Vertex>();
        var lower = new ArrayList<Vertex>();
        for (int i = 0; i + 3 < source.size(); i += 4) {
            List<Vertex> face = source.subList(i, i + 4);
            float min = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY;
            for (Vertex vertex : face) {
                min = Math.min(min, vertex.y());
                max = Math.max(max, vertex.y());
            }
            if (max <= HINGE) {
                upper.addAll(face);
                if (face.get(0).ny() < -0.5F) {
                    for (Vertex vertex : face) lower.add(vertex.at(HINGE - SEAM));
                }
            } else if (min >= HINGE) {
                lower.addAll(face);
                if (face.get(0).ny() > 0.5F) {
                    for (Vertex vertex : face) upper.add(vertex.at(HINGE + SEAM));
                }
            } else {
                for (int j = 0; j < 4; j++) {
                    Vertex vertex = face.get(j);
                    Vertex opposite = face.get((j + 1) % 4);
                    if (vertex.y() == opposite.y()) opposite = face.get((j + 3) % 4);
                    upper.add(vertex.y() <= HINGE ? vertex : vertex.cut(opposite, HINGE + SEAM));
                    lower.add(vertex.y() >= HINGE ? vertex : vertex.cut(opposite, HINGE - SEAM));
                }
            }
        }
        return new Mesh(List.copyOf(upper), List.copyOf(lower));
    }

    private static void draw(List<Vertex> vertices, PoseStack.Pose pose, VertexConsumer sink,
                             int light, int overlay, float red, float green, float blue, float alpha) {
        for (Vertex vertex : vertices) {
            sink.vertex(pose.pose(), vertex.x(), vertex.y(), vertex.z())
                    .color(red, green, blue, alpha).uv(vertex.u(), vertex.v())
                    .overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), vertex.nx(), vertex.ny(), vertex.nz()).endVertex();
        }
    }

    /** ModelPart.Cube emits vertices through the packed overload. */
    private record VertexCapture(List<Vertex> vertices) implements VertexConsumer {
        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                           float u, float v, int overlay, int light, float nx, float ny, float nz) {
            vertices.add(new Vertex(x, y, z, u, v, nx, ny, nz));
        }

        @Override public VertexConsumer vertex(double x, double y, double z) { throw unsupported(); }
        @Override public VertexConsumer color(int r, int g, int b, int a) { throw unsupported(); }
        @Override public VertexConsumer uv(float u, float v) { throw unsupported(); }
        @Override public VertexConsumer overlayCoords(int u, int v) { throw unsupported(); }
        @Override public VertexConsumer uv2(int u, int v) { throw unsupported(); }
        @Override public VertexConsumer normal(float x, float y, float z) { throw unsupported(); }
        @Override public void endVertex() { throw unsupported(); }
        @Override public void defaultColor(int r, int g, int b, int a) { throw unsupported(); }
        @Override public void unsetDefaultColor() { throw unsupported(); }

        private static UnsupportedOperationException unsupported() {
            return new UnsupportedOperationException("Expected packed cube vertex");
        }
    }
}
