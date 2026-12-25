package org.narutoshinobinations.mod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import org.narutoshinobinations.mod.Karma;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.OtsutsukiLineage;

/**
 * The Karma on a player (assets-source/karma/make_karma.py game): the closed seal in the palm, the marks over the arm, the
 * chest and the face when it is open, the eye with them, and from 60 % the line's horn. Textures and boxes, no particles.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class KarmaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** A line's glow, its horn's colour and boxes: centre, half side, half length, half depth (head pixels), shade. */
    private record Horn(int glow, int[] color, float[][] boxes) {}

    private static final Map<String, Horn> HORNS = new HashMap<>();
    private static final ResourceLocation HORN = id("textures/entity/karma/horn.png");
    private static boolean drawingArm;

    public KarmaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID, path);
    }

    private static ResourceLocation marks(Karma.Sync k, AbstractClientPlayer player) {
        return id("textures/entity/karma/" + k.line().key() + "_" + (k.open() ? Karma.step(k.percent()) : 0) + (player.getModelName().equals("slim") ? "_slim" : "") + ".png");
    }

    private static Horn horn(OtsutsukiLineage line) {
        if (HORNS.isEmpty()) try (var in = Minecraft.getInstance().getResourceManager().openAsReader(id("karma/horns.json"))) {
            for (var e : GsonHelper.parse(in).entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                JsonArray g = o.getAsJsonArray("glow"), c = o.getAsJsonArray("color"), b = o.getAsJsonArray("boxes");
                float[][] boxes = new float[b.size()][13];
                for (int i = 0; i < boxes.length; i++) for (int j = 0; j < 13; j++) boxes[i][j] = b.get(i).getAsJsonArray().get(j).getAsFloat();
                HORNS.put(e.getKey(), new Horn(g.get(0).getAsInt() << 16 | g.get(1).getAsInt() << 8 | g.get(2).getAsInt(),
                        new int[]{c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt()}, boxes));
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return HORNS.get(line.key());
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        Karma.Sync k = Karma.seen(player.getId());
        if (k == null || player.isInvisible()) return;
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        // on the outer layer where the player wears one, on the skin where not: never both, they would show double
        ModelPart[][] pairs = {{m.head, m.hat}, {m.body, m.jacket}, {m.rightArm, m.rightSleeve}};
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(marks(k, player)));
        for (ModelPart[] pair : pairs) (pair[1].visible ? pair[1] : pair[0]).render(pose, out, 0xF000F0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        if (!k.open() || Karma.step(k.percent()) < 3 || !m.head.visible) return;
        pose.pushPose();
        m.head.translateAndRotate(pose);
        Horn horn = horn(k.line());
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(HORN));
        for (float[] b : horn.boxes) box(pose.last(), solid, b, horn.color, light);
        pose.popPose();
    }

    private static void box(PoseStack.Pose pose, VertexConsumer out, float[] b, int[] color, int light) {
        Vector3f mid = new Vector3f(b[0], b[1], b[2]).div(16);
        Vector3f[] half = {new Vector3f(b[3], b[4], b[5]).div(16), new Vector3f(b[6], b[7], b[8]).div(16), new Vector3f(b[9], b[10], b[11]).div(16)};
        for (int axis = 0; axis < 3; axis++) for (int sign = -1; sign <= 1; sign += 2) {
            Vector3f n = new Vector3f(half[axis]).mul(sign), u = half[(axis + 1) % 3], v = half[(axis + 2) % 3], normal = new Vector3f(n).normalize();
            for (int c = 0; c < 4; c++) {
                int su = c == 0 || c == 3 ? -1 : 1, sv = c < 2 ? -1 : 1;
                Vector3f at = new Vector3f(mid).add(n).add(u.x * su, u.y * su, u.z * su).add(v.x * sv, v.y * sv, v.z * sv);
                out.vertex(pose.pose(), at.x, at.y, at.z).color(Math.round(color[0] * b[12]), Math.round(color[1] * b[12]), Math.round(color[2] * b[12]), 255)
                        .uv((su + 1) / 2F, (sv + 1) / 2F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(pose.normal(), normal.x, normal.y, normal.z).endVertex();
            }
        }
    }

    /** One's own arm, seen from one's own eyes. */
    @SubscribeEvent
    public static void arm(RenderArmEvent event) {
        Karma.Sync k = Karma.seen(event.getPlayer().getId());
        if (drawingArm || k == null || event.getArm() != HumanoidArm.RIGHT
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(event.getPlayer()) instanceof PlayerRenderer renderer)) return;
        drawingArm = true;
        try {
            renderer.renderRightHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getPlayer());
        } finally {
            drawingArm = false;
        }
        PlayerModel<AbstractClientPlayer> m = renderer.getModel();
        (m.rightSleeve.visible ? m.rightSleeve : m.rightArm).render(event.getPoseStack(),
                event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(marks(k, event.getPlayer()))), 0xF000F0, OverlayTexture.NO_OVERLAY);
        event.setCanceled(true);
    }

    /** Over the chakra: how far the mark is, while it is still growing or open. */
    static void hud(Minecraft minecraft, GuiGraphics graphics, int x, int y) {
        Karma.Sync k = Karma.seen(minecraft.player.getId());
        if (k == null || k.percent() >= 100 && !k.open()) return;
        int glow = horn(k.line()).glow;
        graphics.drawString(minecraft.font, ModText.text(k.awake() ? "hud.karma.awake" : k.open() ? "hud.karma.open" : "hud.karma", (int) k.percent()), x, y, glow, true);
        graphics.fill(x, y + 11, x + 92, y + 14, 0xFF1A1622);
        graphics.fill(x, y + 11, x + Math.round(92 * k.percent() / 100), y + 14, 0xFF000000 | glow);
        for (int at : new int[]{30, 60}) graphics.fill(x + 92 * at / 100, y + 11, x + 92 * at / 100 + 1, y + 14, 0xFFFFFFFF);
    }
}
