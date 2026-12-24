package org.narutoshinobinations.mod.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.util.RenderUtils;

/**
 * Draws a bone of many turned cubes cheaply. GeckoLib turns every cube anew each frame (three quaternions and a pose per cube);
 * the round beasts have thousands, so each cube's own turn is worked into its corners once and only the bone moves after that.
 */
final class BakedCubes {
    private static final int VERTEX = 8;   // x y z, u v, normal
    /** By identity: GeckoLib's bones are equal by name, and every beast has a "body". Gone with the model on a resource reload. */
    private static final Map<GeoBone, float[]> BAKED = new MapMaker().weakKeys().makeMap();
    /** The self-test compares both ways of drawing. */
    static boolean on = true;

    private BakedCubes() {}

    /** False: this bone holds a flat cube (GeckoLib mends its normals per frame), draw it the usual way. */
    static boolean draw(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!on) return false;
        if (bone.isHidden() || bone.getCubes().isEmpty()) return true;
        float[] all = BAKED.computeIfAbsent(bone, BakedCubes::bake);
        if (all.length == 0) return false;
        Matrix4f at = pose.last().pose();
        Matrix3f turn = pose.last().normal();
        Vector3f p = new Vector3f(), n = new Vector3f();
        for (int i = 0; i < all.length; i += VERTEX) {
            at.transformPosition(all[i], all[i + 1], all[i + 2], p);
            if (i % (4 * VERTEX) == 0) turn.transform(n.set(all[i + 5], all[i + 6], all[i + 7]));
            buffer.vertex(p.x, p.y, p.z, red, green, blue, alpha, all[i + 3], all[i + 4], overlay, light, n.x, n.y, n.z);
        }
        return true;
    }

    private static float[] bake(GeoBone bone) {
        int quads = 0;
        for (GeoCube cube : bone.getCubes()) {
            if (cube.size().x() == 0 || cube.size().y() == 0 || cube.size().z() == 0) return new float[0];
            for (GeoQuad quad : cube.quads()) if (quad != null) quads++;
        }
        float[] all = new float[quads * 4 * VERTEX];
        int i = 0;
        for (GeoCube cube : bone.getCubes()) {
            PoseStack own = new PoseStack();
            RenderUtils.translateToPivotPoint(own, cube);
            RenderUtils.rotateMatrixAroundCube(own, cube);
            RenderUtils.translateAwayFromPivotPoint(own, cube);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;
                Vector3f n = own.last().normal().transform(new Vector3f(quad.normal()));
                for (var vertex : quad.vertices()) {
                    Vector3f p = own.last().pose().transformPosition(new Vector3f(vertex.position()));
                    for (float value : new float[] {p.x, p.y, p.z, vertex.texU(), vertex.texV(), n.x, n.y, n.z}) all[i++] = value;
                }
            }
        }
        return all;
    }
}
