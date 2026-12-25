package org.narutoshinobinations.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.narutoshinobinations.mod.JutsuModelEntity;
import org.narutoshinobinations.mod.HyotonManager;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Deidara's clay models (JutsuModelEntity): lit from within, turned along their flight. */
public class JutsuModelRenderer extends GeoEntityRenderer<JutsuModelEntity> {
    public JutsuModelRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            private ResourceLocation at(String folder, JutsuModelEntity e, String suffix) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, folder + "/entity/" + e.model() + suffix);
            }

            @Override
            public ResourceLocation getModelResource(JutsuModelEntity e) {
                return at("geo", e, ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(JutsuModelEntity e) {
                return new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/" + e.model() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(JutsuModelEntity e) {
                return at("animations", e, ".animation.json");
            }
        });
        shadowRadius = 0.0F;
    }

    private static final ResourceLocation HAIR = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/kaguya_hair.png");

    @Override
    public boolean shouldRender(JutsuModelEntity e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return e.tethered() != null || super.shouldRender(e, frustum, x, y, z);   // the lock is long: seen even when the bound one is not
    }

    /** Kaguya's Hair Bind: one lock of her hair, three strands twisted tight, growing from the small of her back to the
     * one it holds (reaching them in 8 ticks), waving as it goes and following both of them every frame. */
    private static void hairLock(JutsuModelEntity e, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        net.minecraft.world.entity.Entity from = e.tethered(), to = e.followed();
        if (from == null || to == null) return;
        Vec3 origin = e.getPosition(partialTick);
        float bodyYaw = from instanceof net.minecraft.world.entity.LivingEntity l ? Mth.rotLerp(partialTick, l.yBodyRotO, l.yBodyRot) : from.getYRot();
        Vec3 back = Vec3.directionFromRotation(0, bodyYaw);
        Vec3 a = from.getPosition(partialTick).add(0, from.getBbHeight() * 0.5, 0).subtract(back.scale(0.4)).subtract(origin);
        Vec3 b = to.getPosition(partialTick).add(0, to.getBbHeight() * 0.55, 0).subtract(origin);
        Vec3 dir = b.subtract(a);
        double length = dir.length();
        if (length < 0.3) return;
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        float time = e.tickCount + partialTick, grow = Math.min(1.0F, time / 8.0F);
        int n = Math.max(8, (int) (length * 4));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(HAIR));
        PoseStack.Pose last = pose.last();
        for (int strand = 0; strand < 3; strand++) {
            double twist = strand * Math.PI * 2 / 3;
            Vec3 prev = null;
            for (int i = 0; i <= n; i++) {
                double t = grow * i / (double) n, swell = Math.sin(Math.PI * t);
                double wave = Math.sin(t * 8 - time * 0.18) * 0.35 * swell, rise = Math.cos(t * 6 - time * 0.14) * 0.25 * swell;
                double tw = t * length * 5 + twist;   // the strands wind round each other: one lock, not three
                Vec3 p = a.add(dir.scale(t)).add(side.scale(wave + Math.cos(tw) * 0.06)).add(up.scale(rise + Math.sin(tw) * 0.06));
                if (prev != null) box(vc, last, prev, p, (float) (0.05 - 0.018 * t), i / (float) n, light);
                prev = p;
            }
        }
    }

    /** One straight piece of a strand, as a square tube from p to q. */
    private static void box(VertexConsumer vc, PoseStack.Pose last, Vec3 p, Vec3 q, float r, float v, int light) {
        Vec3 t = q.subtract(p).normalize();
        Vec3 n1 = t.cross(Math.abs(t.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize(), n2 = t.cross(n1);
        Vec3[] c = {n1.add(n2), n1.subtract(n2), n1.reverse().subtract(n2), n1.reverse().add(n2)};
        for (int k = 0; k < 4; k++) {
            Vec3 c0 = c[k].scale(r), c1 = c[(k + 1) % 4].scale(r), face = c0.add(c1).normalize();
            float u0 = k * 0.25F, u1 = u0 + 0.25F;
            vert(vc, last, p.add(c0), u0, v, face, light);
            vert(vc, last, p.add(c1), u1, v, face, light);
            vert(vc, last, q.add(c1), u1, v + 0.02F, face, light);
            vert(vc, last, q.add(c0), u0, v + 0.02F, face, light);
        }
    }

    private static void vert(VertexConsumer vc, PoseStack.Pose last, Vec3 p, float u, float v, Vec3 n, int light) {
        vc.vertex(last.pose(), (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(last.normal(), (float) n.x, (float) n.y, (float) n.z).endVertex();
    }

    private static final ResourceLocation ASH = new ResourceLocation(NarutoShinobiNationsMod.MOD_ID, "textures/entity/kaguya_dust.png");
    private static final int FLAKES = 2600;
    /** A standing figure as boxes (half width, height, half depth, centre x, bottom y) and each one's share of the flakes. */
    private static final float[][] FIGURE = {{0.25F, 0.72F, 0.13F, 0, 0.7F, 0.32F}, {0.23F, 0.46F, 0.23F, 0, 1.4F, 0.52F},
            {0.1F, 0.7F, 0.12F, 0.35F, 0.7F, 0.64F}, {0.1F, 0.7F, 0.12F, -0.35F, 0.7F, 0.76F},
            {0.12F, 0.72F, 0.12F, 0.125F, 0, 0.88F}, {0.12F, 0.72F, 0.12F, -0.125F, 0, 1}};
    private static final float[] LUMP = {0.5F, 1, 0.5F, 0, 0, 1};

    /** What the Ash Bones leave (user, 20 Dec 2026: "like real ash, black, white and grey, many tiny flakes rising into the
     * air"): the one struck stands for a moment as grey ash, then comes apart from the top and drifts up on the wind. */
    private static void ash(JutsuModelEntity e, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = e.tickCount + partialTick, scale = e.scale(), flake = Mth.clamp(scale, 0.5F, 2.0F);
        boolean lump = !e.kind().equals("kaguya_dust");
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(ASH));
        PoseStack.Pose last = pose.last();
        float turn = -e.getYRot() * Mth.DEG_TO_RAD, wind = AburameSwarmDraw.hash(e.getId()) * Mth.TWO_PI;
        for (int i = 0; i < (lump ? FLAKES / 3 : FLAKES); i++) {
            int n = i * 16 + e.getId() * 7919;
            float pick = AburameSwarmDraw.hash(n), u = AburameSwarmDraw.hash(n + 1) * 2 - 1, v = AburameSwarmDraw.hash(n + 2),
                    side = AburameSwarmDraw.hash(n + 3), late = AburameSwarmDraw.hash(n + 4), whim = AburameSwarmDraw.hash(n + 5);
            float[] box = LUMP;
            if (!lump) for (float[] part : FIGURE) if (pick <= part[5]) { box = part; break; }
            // a spot on the box's skin: its front, back or sides
            float x = side < 0.7F ? u * box[0] : side < 0.85F ? box[0] : -box[0], z = side < 0.35F ? box[2] : side < 0.7F ? -box[2] : u * box[2];
            float y = box[4] + v * box[1], tall = lump ? 1 : 1.86F;
            x += box[3];
            float age = time - (3 + (1 - y / tall) * 22 + late * 9), life = 24 + whim * 22;
            if (age > life) continue;
            float gone = Math.max(0, age) / life, a = Math.max(0, age);
            float swirl = a / 20, phase = late * Mth.TWO_PI;
            Vec3 at = new Vec3(x, y, z).yRot(turn).scale(scale).add(
                    Mth.cos(wind) * (0.012F * a + 0.0007F * a * a) + Mth.sin(a * 0.21F + phase) * 0.14F * swirl,
                    (0.015F + 0.03F * whim) * a + 0.0011F * a * a,
                    Mth.sin(wind) * (0.012F * a + 0.0007F * a * a) + Mth.cos(a * 0.17F + phase * 2) * 0.14F * swirl);
            // standing, the flakes are broad enough to close the figure; loose, they are specks
            float size = flake * Mth.lerp(Mth.clamp(age / 5, 0, 1), 0.06F, 0.014F + 0.026F * whim * whim) * (1 - 0.5F * gone);
            int grey = whim < 0.2F ? 35 + (int) (late * 40) : whim < 0.82F ? 100 + (int) (late * 70) : 190 + (int) (late * 50);
            int alpha = (int) (255 * Mth.clamp((1 - gone) * 3, 0, 1));
            // each flake tumbles as it goes
            float spin = phase + a * (0.12F + 0.2F * late), tilt = pick * 40 + a * 0.15F;
            Vec3 right = new Vec3(Mth.cos(spin), Mth.sin(tilt) * 0.6F, Mth.sin(spin)).normalize();
            Vec3 up = right.cross(new Vec3(-Mth.sin(spin) * Mth.sin(tilt), 0.35F, Mth.cos(spin))).normalize().cross(right).scale(size);
            if (up.lengthSqr() < 1.0E-8) continue;
            right = right.scale(size);
            float cu = (i & 3) * 0.25F, cv = (i >> 2 & 3) * 0.25F;
            speck(vc, last, at.subtract(right).subtract(up), cu, cv, grey, alpha, light);
            speck(vc, last, at.add(right).subtract(up), cu + 0.25F, cv, grey, alpha, light);
            speck(vc, last, at.add(right).add(up), cu + 0.25F, cv + 0.25F, grey, alpha, light);
            speck(vc, last, at.subtract(right).add(up), cu, cv + 0.25F, grey, alpha, light);
        }
    }

    private static void speck(VertexConsumer vc, PoseStack.Pose last, Vec3 p, float u, float v, int grey, int alpha, int light) {
        vc.vertex(last.pose(), (float) p.x, (float) p.y, (float) p.z).color(grey, grey, grey, alpha).uv(u, v)
                .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(last.normal(), 0, 1, 0).endVertex();
    }

    @Override
    public void render(JutsuModelEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.kind().equals(HyotonManager.WINTER)) {   // Endless Winter is snow, not a model (user, 26 Nov)
            snow(e);
            return;
        }
        if (e.kind().startsWith("kaguya_dust")) {
            ash(e, partialTick, pose, buffers, light);
            return;
        }
        if (e.kind().startsWith("ots_shot_")) {
            SusanooAvatarRenderer.shot(e, partialTick, pose, buffers);
            return;
        }
        if (OtsutsukiFx.draws(e.kind())) {
            OtsutsukiFx.render(e, partialTick, pose, buffers, light);
            return;
        }
        if (e.kind().startsWith("ots_") && OtsutsukiFx.hidden(e)) return;
        if (renderAsCaster(e, partialTick, pose, buffers, light)) return;
        if (e.kind().equals("kaguya_hair_wrap")) {
            hairLock(e, partialTick, pose, buffers, light);
            if (e.tickCount < 8) return;   // the coils show once the lock has reached them
        }
        if (closeWorn(e)) return;
        pose.pushPose();
        // a model on someone (the ice wings) is drawn exactly where that one is drawn this frame: no lagging a tick behind
        net.minecraft.world.entity.Entity followed = e.followed();
        if (followed != null && (e.kind().startsWith("hyoton_") || e.kind().equals("kinshiki_ring") || e.kind().equals("kaguya_hair_wrap") || e.kind().startsWith("ots_") || e.kind().startsWith("turk_") || e.kind().startsWith("nation_"))) {
            pose.translate(followed.getPosition(partialTick).x - e.getPosition(partialTick).x,
                    followed.getPosition(partialTick).y - e.getPosition(partialTick).y,
                    followed.getPosition(partialTick).z - e.getPosition(partialTick).z);
        }
        float scale = e.scale();
        if (e.kind().equals(JutsuModelEntity.STAFF)) scale = staffWidth(e);
        else if (e.kind().startsWith("nation_") && !e.lowered()) {   // it swells into being instead of blinking in
            float in = Math.min(1.0F, (e.tickCount + partialTick) / 7.0F) - 1.0F;
            scale *= 1.0F + 2.7F * in * in * in + 1.7F * in * in;
        }
        // his ring sized for a player sat inside the 3.3-block body: grown with him it stands clear behind his shoulders
        if (e.kind().equals("kinshiki_ring") && followed instanceof net.minecraft.world.entity.player.Player fp && org.narutoshinobinations.mod.KinshikiForm.on(fp)) scale *= 1.7F;
        // the mirror a Ctrl+right-click would jump to swells a little and glows
        if (e.kind().equals(HyotonManager.MIRROR) && ClientHyotonMirrors.inMirror() && ClientHyotonMirrors.aimed() == e) {
            scale *= 1.12F + 0.04F * Mth.sin((e.tickCount + partialTick) * 0.5F);
        }
        // the projectile flies through its middle: models are drawn standing on y 0, so lower the fliers by half; the
        // clone's projectile flies at eye height, so his feet go down to the ground; the dolls, the blast and C4 stand
        if (e.kind().equals(JutsuModelEntity.CLAY_CLONE)) pose.translate(0.0D, -1.5D, 0.0D);
        else if (e.kind().equals(JutsuModelEntity.CLAY_BIRD) || e.kind().equals(JutsuModelEntity.CLAY_DRAGON) || e.kind().equals(JutsuModelEntity.CLAY_C3))
            pose.translate(0.0D, -0.5D * scale, 0.0D);
        else if (e.kind().equals("ots_pheasant") || e.kind().equals("ots_serpent") || e.kind().equals("ots_crystaldragon") || e.kind().equals("ots_fist") || e.kind().equals("ots_vacuumfist") || e.kind().equals("turk_ok")) pose.translate(0.0D, -0.5D * scale, 0.0D);
        else if (e.lowered()) pose.translate(0.0D, -e.middle() * scale, 0.0D);
        if (e.kind().equals(JutsuModelEntity.STAFF) && followed != null) pose.translate(0.0D, followed.getEyeHeight() - 0.45D, 0.0D);   // held at his chest
        if ((e.kind().equals("nation_de_amber") || e.kind().equals("nation_gr_medusa") || e.kind().startsWith("nation_kr_yut")) && followed != null) pose.translate(0.0D, followed.getBbHeight() + 0.25D, 0.0D);
        if (e.kind().startsWith("turk_nazar") && followed != null) pose.translate(0.0D, followed.getBbHeight() + 0.2D, 0.0D);   // over his head
        pose.scale(scale, scale, scale);
        super.render(e, yaw, partialTick, pose, buffers, solid(e) ? light : LightTexture.FULL_BRIGHT);
        pose.popPose();
        if (e.kind().equals(HyotonManager.MIRROR)) drawCaster(e, partialTick, pose, buffers, light, true);
    }

    private static float staffWidth(JutsuModelEntity e) {
        return 0.4F + 0.03F * e.scale();
    }

    /** What closes round its wearer would fill his own first-person view: he alone does not see it. */
    private static boolean closeWorn(JutsuModelEntity e) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return switch (e.kind()) {
            case "nation_de_dragon_blood", "nation_de_tarnkappe", "nation_cn_stone", "nation_cn_fly", "nation_ru_shell", "nation_es_cid", "nation_mx_jaguar", "nation_mx_mirror",
                    "nation_gr_lionskin", "nation_kr_hat", "nation_iq_tablet", "nation_fi_kantele" ->
                    mc.options.getCameraType().isFirstPerson() && e.followed() != null && e.followed() == mc.getCameraEntity();
            default -> false;
        };
    }

    private static long lastSnowTick = -1;

    /** Snowflakes falling around the local player while they are inside an Endless Winter (once per game tick). */
    private static void snow(JutsuModelEntity e) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        long now = mc.level.getGameTime();
        if (now == lastSnowTick) return;
        if (mc.player.position().subtract(e.position()).horizontalDistanceSqr() > 96.0 * 96.0) return;   // markers 128 apart
        lastSnowTick = now;
        net.minecraft.util.RandomSource random = mc.level.random;
        for (int index = 0; index < 14; index++) {
            double x = mc.player.getX() + (random.nextDouble() - 0.5) * 32;
            double z = mc.player.getZ() + (random.nextDouble() - 0.5) * 32;
            double y = mc.player.getY() + 4 + random.nextDouble() * 10;
            mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.05, -0.08 - random.nextDouble() * 0.06, (random.nextDouble() - 0.5) * 0.05);
        }
    }

    @Override
    public Vec3 getRenderOffset(JutsuModelEntity e, float partialTick) {
        var projectile = e.clayProjectile();
        return projectile == null ? super.getRenderOffset(e, partialTick)
                : projectile.getPosition(partialTick).subtract(e.getPosition(partialTick));
    }

    @Override
    public void renderRecursively(PoseStack pose, JutsuModelEntity e, GeoBone bone, RenderType type,
                                  MultiBufferSource buffers, VertexConsumer consumer, boolean reRender,
                                  float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if (e.kind().equals("kinshiki_wind")) alpha *= Mth.clamp((12 - e.tickCount - partialTick) / 6, 0, 1);   // the wind thins out
        else if (e.kind().equals("kinshiki_crack")) alpha *= Mth.clamp((60 - e.tickCount - partialTick) / 15, 0, 1);
        else if (e.kind().equals("kinshiki_impact")) alpha *= Mth.clamp((10 - e.tickCount - partialTick) / 6, 0, 1);
        else if (e.kind().equals("kinshiki_trident_stuck")) alpha *= Mth.clamp((40 - e.tickCount - partialTick) / 8, 0, 1);
        if (alpha <= 0.0F) return;
        if (e.kind().equals(JutsuModelEntity.CLAY_BLAST)) {
            float age = e.tickCount + partialTick;
            alpha *= switch (bone.getName()) {
                case "core" -> Mth.clamp((9 - age) / 6, 0, 1);
                case "ring" -> Mth.clamp((14 - age) / 9, 0, 1);
                case "smoke" -> 0.82F * Mth.clamp(age / 5, 0, 1) * Mth.clamp((JutsuModelEntity.CLAY_BLAST_TICKS - age) / 13, 0, 1);
                default -> 1.0F;
            };
            if (alpha <= 0.0F) return;
        }
        super.renderRecursively(pose, e, bone, type, buffers, consumer, reRender, partialTick, light, overlay, red, green, blue, alpha);
    }

    /** C4 (23 Nov, user): the giant first looks just like its maker, his own skin, then swells up fat before it bursts. */
    private static boolean renderAsCaster(JutsuModelEntity e, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        return e.kind().equals(JutsuModelEntity.CLAY_C4) && drawCaster(e, partialTick, pose, buffers, light, false);
    }

    private static boolean drawCaster(JutsuModelEntity e, float partialTick, PoseStack pose, MultiBufferSource buffers,
                                      int light, boolean reflection) {
        if (!(e.looksLike() instanceof net.minecraft.client.player.AbstractClientPlayer player)
                || !(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player)
                instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer)) return false;
        net.minecraft.client.model.PlayerModel<net.minecraft.client.player.AbstractClientPlayer> model = renderer.getModel();
        float age = e.tickCount + partialTick, swell = Mth.clamp(age / org.narutoshinobinations.mod.DeidaraClanJutsuManager.C4_SWELL, 0.0F, 1.0F);
        if (reflection) swell = 0;
        float wide = e.scale() * (1.0F + 0.8F * swell * swell), tall = e.scale() * (1.0F + 0.2F * swell);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - e.getYRot()));
        if (reflection) {   // the caster standing in the glass, whole, centred, inside the frame
            float size = e.scale() * 1.25F;   // 1.8 tall x 1.25 = 2.25 of the 3.0 high glass (times the mirror scale)
            pose.translate(0.0D, e.scale() * 1.625D - 0.9D * size, -0.04D);
            wide = tall = size;
        }
        pose.scale(-wide, -tall, reflection ? 0.06F : wide);
        pose.translate(0.0D, -1.501D, 0.0D);
        // the model is the one his own renderer shares: it sets these again before it draws him
        model.attackTime = 0.0F;
        model.riding = false;
        model.young = false;
        model.crouching = false;
        model.leftArmPose = model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        model.setupAnim(player, 0.0F, 0.0F, age, 0.0F, 0.0F);
        model.leftArm.zRot = -0.5F * swell;   // arms pushed out by the swelling
        model.rightArm.zRot = 0.5F * swell;
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        var consumer = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        model.renderToBuffer(pose, consumer, reflection ? LightTexture.FULL_BRIGHT : light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                reflection ? 0.62F : 1.0F, reflection ? 0.87F : 1.0F, 1.0F, reflection ? 0.80F : 1.0F);
        pose.popPose();
        return true;
    }

    @Override
    protected void applyRotations(JutsuModelEntity e, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, e.yRotO, e.getYRot())));
        if (e.kind().equals(HyotonManager.NEEDLE)) {
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, e.xRotO, e.getXRot())));
            return;
        }
        double middle = e.middle();
        pose.translate(0.0D, middle, 0.0D);   // pitch about the middle, not the feet
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, e.xRotO, e.getXRot())));
        if (e.kind().equals(JutsuModelEntity.STAFF)) pose.scale(1.0F, 1.0F, e.scale() / staffWidth(e));   // the model is one block long
        pose.translate(0.0D, -middle, 0.0D);
    }

    /** Iron, wood and fur take the light of the place; the bead and the molten rock glow. */
    private static boolean solid(JutsuModelEntity e) {
        return switch (e.kind()) {
            case "turk_demir_dag", "turk_tug", "turk_kurt", "turk_ok" -> true;
            case "nation_de_sound", "nation_de_whirlpool", "nation_de_tarnkappe", "nation_es_rose", "nation_es_soul", "nation_es_levante", "nation_cn_roar",
                    "nation_cn_azure", "nation_cn_bird", "nation_ps_anka", "nation_en_mist", "nation_en_excalibur", "nation_ru_storm", "nation_ru_snow_veil",
                    "nation_eg_flood", "nation_eg_sunbolt", "nation_eg_pyramid", "nation_ir_simurgh", "nation_ir_arash", "nation_mx_mirror", "nation_mx_macuahuitl",
                    "nation_mx_quetzalcoatl", "nation_mx_sunstone", "nation_mx_cactus",
                    "nation_gr_bolt", "nation_kr_hat", "nation_kr_foxfire", "nation_kr_cannonball", "nation_iq_tiamat", "nation_fi_note", "nation_fi_swamp",
                    "nation_fi_sauna", "nation_fi_firefox", "nation_gh_web", "nation_gh_stool", "nation_gh_box", "nation_gh_hornets" -> false;
            default -> e.kind().startsWith("nation_");
        };
    }

    @Override
    public RenderType getRenderType(JutsuModelEntity e, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return solid(e) ? RenderType.entityCutoutNoCull(texture) : RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer,
                                  int light, int overlay, float red, float green, float blue, float alpha) {
        if (!BakedCubes.draw(pose, bone, buffer, light, overlay, red, green, blue, alpha)) super.renderCubesOfBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
    }
}
