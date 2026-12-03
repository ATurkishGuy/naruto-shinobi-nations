package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.*;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The Wood Human's shoulder dragon: one modelled head plus one body segment repeated along the path.
 * The body always starts at the Wood Human's shoulder: in flight and while reeling back it trails to
 * the head; once bound it sags from the shoulder to the target and spirals around it, sized from that
 * target's hitbox (a pig gets a thin coil, a Bijuu a thick one).
 */
public final class WoodHumanDragonRenderer extends GeoEntityRenderer<WoodHumanDragonEntity> {
    private record Frame(Vec3 at, Vec3 dir, double thick) {}
    /** Segment cross-section is 12 model units = 0.75 blocks at scale 1. */
    private static final double SEGMENT_WIDTH = 0.75;
    private List<Frame> frames = List.of();
    private Frame head;

    public WoodHumanDragonRenderer(EntityRendererProvider.Context c) {
        super(c, new GeoModel<>() {
            private ResourceLocation id(String path) {return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, path);}
            @Override public ResourceLocation getModelResource(WoodHumanDragonEntity e) {return id("geo/avatars/wood_human_dragon.geo.json");}
            @Override public ResourceLocation getTextureResource(WoodHumanDragonEntity e) {return id("textures/entity/avatars/wood_human_dragon.png");}
            @Override public ResourceLocation getAnimationResource(WoodHumanDragonEntity e) {return id("animations/avatars/wood_human_dragon.animation.json");}
        });
        shadowRadius = 0;
    }

    @Override public boolean shouldRender(WoodHumanDragonEntity e, Frustum f, double x, double y, double z) {return e.distanceToSqr(x, y, z) < 256d * 256;}

    @Override public void render(WoodHumanDragonEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        if (!buildPath(e, partial)) return;
        super.render(e, yaw, partial, pose, buffer, light);
    }

    /** Orientation is applied per copy in {@link #actuallyRender}. */
    @Override protected void applyRotations(WoodHumanDragonEntity e, PoseStack pose, float age, float yaw, float partial) {}

    @Override public void actuallyRender(PoseStack pose, WoodHumanDragonEntity e, BakedGeoModel model, RenderType renderType, MultiBufferSource source, VertexConsumer buffer,
                                         boolean reRender, float partial, int light, int overlay, float r, float g, float b, float a) {
        GeoBone headBone = model.getBone("head").orElse(null), segment = model.getBone("segment").orElse(null);
        if (headBone == null || segment == null) return;
        // Let GeckoLib advance the jaw animation without drawing the bones at the entity origin.
        headBone.setHidden(true); headBone.setChildrenHidden(true); segment.setHidden(true);
        super.actuallyRender(pose, e, model, renderType, source, buffer, reRender, partial, light, overlay, r, g, b, a);
        headBone.setHidden(false); headBone.setChildrenHidden(false); segment.setHidden(false);
        for (Frame frame : frames) drawCopy(pose, e, segment, frame, 1, renderType, source, buffer, partial, light, overlay, r, g, b, a);
        drawCopy(pose, e, headBone, head, 1.15, renderType, source, buffer, partial, light, overlay, r, g, b, a);
    }

    private void drawCopy(PoseStack pose, WoodHumanDragonEntity e, GeoBone bone, Frame frame, double extra, RenderType renderType, MultiBufferSource source,
                          VertexConsumer buffer, float partial, int light, int overlay, float r, float g, float b, float a) {
        Vec3 d = frame.dir().lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : frame.dir().normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        float s = (float) (frame.thick() / SEGMENT_WIDTH * extra);
        pose.pushPose();
        pose.translate(frame.at().x, frame.at().y, frame.at().z);
        // Models face -Z: the same 180-yaw turn GeckoLib uses for entities, then tilt the front up/down.
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(s, s, s);
        renderRecursively(pose, e, bone, renderType, source, buffer, true, partial, light, overlay, r, g, b, a);
        pose.popPose();
    }

    /** Fills {@link #frames} tail-to-neck in coordinates relative to the head entity. */
    private boolean buildPath(WoodHumanDragonEntity e, float partial) {
        var target = e.target(); var visual = e.visualTarget(); var wood = e.wood();
        if (target == null || visual == null || !(wood instanceof WoodHumanEntity woodHuman)) return false;
        Vec3 origin = e.getPosition(partial);
        double time = e.tickCount + partial;
        List<Vec3> points = new ArrayList<>();
        List<Double> sizes = new ArrayList<>();
        Vec3 look;
        if (e.bound()) {
            double w = visual.getBbWidth(), h = visual.getBbHeight();
            double thick = Mth.clamp(Math.min(w, h) * 0.24, 0.3, 3.5);
            double radius = w * 0.5 + thick * 0.55;
            double turns = Mth.clamp(h / (thick * 1.7), 1.5, 5);
            double y0 = h * 0.06, y1 = h * 0.8;
            int n = (int) Mth.clamp(2 * Math.PI * radius * turns / (thick * 0.85), 10, 96);
            Vec3 base = visual.getPosition(partial);
            // The body stays rooted in the Wood Human's shoulder and sags down to where the coil starts.
            Vec3 start = woodHuman.shoulderPosition(partial);
            Vec3 coilStart = base.add(Math.cos(time * 0.04) * radius, y0, Math.sin(time * 0.04) * radius);
            Vec3 tether = coilStart.subtract(start);
            int m = (int) Mth.clamp(tether.length() / (1.6 * 0.85), 2, 96);
            for (int i = 0; i < m; i++) {
                double u = i / (double) m;
                points.add(start.add(tether.scale(u)).add(0, -Math.sin(u * Math.PI) * Math.min(6, tether.length() * 0.12), 0));
                sizes.add(Mth.lerp(u, 1.6, thick));
            }
            for (int i = 0; i <= n; i++) {
                double u = i / (double) n;
                // a slow crawl around the target plus a breathing squeeze
                double angle = u * turns * 2 * Math.PI + time * 0.04;
                double rad = radius * (1 + 0.04 * Math.sin(time * 0.25 + u * 9));
                points.add(base.add(Math.cos(angle) * rad, y0 + (y1 - y0) * u, Math.sin(angle) * rad));
                sizes.add(thick);
            }
            // last coil to the head, which sits outside the body where other players can strike it
            Vec3 last = points.get(points.size() - 1);
            for (int i = 1; i < 4; i++) {points.add(last.lerp(origin, i / 4d)); sizes.add(thick);}
            look = visual.getBoundingBox().getCenter().subtract(origin).multiply(1, 0.3, 1);
        } else {
            Vec3 start = woodHuman.shoulderPosition(partial);
            Vec3 span = origin.subtract(start);
            double thick = 1.6, length = span.length();
            int n = (int) Mth.clamp(length / (thick * 0.85), 2, 96);
            Vec3 side = span.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
            for (int i = 0; i <= n; i++) {
                double u = i / (double) n;
                // serpentine flight: the wave travels from head to tail and fades at both ends
                double sway = Math.sin(u * Math.PI) * Math.min(3, length * 0.08) * Math.sin(u * 5 * Math.PI - time * 0.5);
                points.add(start.add(span.scale(u)).add(side.scale(sway)).add(0, Math.sin(u * Math.PI) * Math.min(4, length * 0.1), 0));
                sizes.add(thick * (0.5 + 0.5 * u));
            }
            look = span;
        }
        List<Frame> out = new ArrayList<>(points.size());
        for (int i = 0; i < points.size() - 1; i++) {
            Vec3 prev = points.get(Math.max(0, i - 1)), next = points.get(i + 1);
            out.add(new Frame(points.get(i).subtract(origin), next.subtract(prev), sizes.get(i)));
        }
        frames = out;
        head = new Frame(Vec3.ZERO, look, sizes.get(sizes.size() - 1));
        return true;
    }
}
