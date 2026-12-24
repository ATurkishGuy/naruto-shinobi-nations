package org.narutoshinobinations.story.client;

import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.narutoshinobinations.mod.ModText;
import org.narutoshinobinations.story.StoryMod;
import org.narutoshinobinations.story.StoryTrack;

/**
 * The followed quest on the screen (user, 22 Dec 2026: "like The Witcher"): at the right edge its name, what to do now and
 * how far along it is; in the world a gold mark over the goal with its distance, which slides along the screen's edge as an
 * arrow when the goal is out of sight. The server says what and where (StoryTrack), the distance follows the player live.
 */
@Mod.EventBusSubscriber(modid = StoryMod.MOD_ID, value = Dist.CLIENT)
public final class StoryWay {
    private static final int GOLD = 0xFFE3BE6E, TEXT = 0xFFEFE6D4, DIM = 0xFFB3A78F, DONE = 0xFF8FD07A, WAIT = 0xFF9FC4E8, W = 150;
    static boolean enabled = true;
    private static volatile StoryTrack.TrackPacket track;
    private static long changed;
    /** The camera of the last frame, to find the goal on the screen. */
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 eye = Vec3.ZERO;

    private StoryWay() {
    }

    public static void set(StoryTrack.TrackPacket next) {
        StoryTrack.TrackPacket last = track;
        track = next.key().isEmpty() ? null : next;
        if (track == null || last != null && last.goal().equals(next.goal()) && last.key().equals(next.key())) return;
        changed = System.currentTimeMillis();   // a new thing to do: the text glows for a moment
        if (last != null && Minecraft.getInstance().screen == null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.7F, 0.6F));
        }
    }

    /** What is followed now, or null (the self-test reads it). */
    public static StoryTrack.TrackPacket track() {
        return track;
    }

    /** An objective's words without the "(… blocks, …)" that the mark shows live. */
    static Component goal(String entry) {
        return Component.literal(StoryScreen.text(entry).getString().replaceAll("\\s*[(（][^()（）]*(?:#|%\\d*\\$?s)[^()（）]*[)）]", "").replace("#", "").trim());
    }

    /** One line of progress: how many, how much, or the hour it waits for. */
    static Component count(String entry) {
        String[] p = entry.split("\\|");
        return switch (p[0]) {
            case "item" -> Component.empty().append(BuiltInRegistries.ITEM.get(new ResourceLocation(p[1])).getDescription()).append(": " + p[2] + "/" + p[3]);
            case "found" -> ModText.text("story.found", p[1], p[2]);
            case "foes" -> ModText.text("story.count.foes", p[1]);
            default -> ModText.text("story.count.hour." + p[1]);
        };
    }

    static int countColor(String entry) {
        String[] p = entry.split("\\|");
        return p[0].equals("item") && Integer.parseInt(p[2]) >= Integer.parseInt(p[3]) ? DONE : p[0].equals("hour") ? WAIT : DIM;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        track = null;
    }

    @SubscribeEvent
    public static void camera(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        VIEW.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
        eye = event.getCamera().getPosition();
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        StoryTrack.TrackPacket t = track;
        if (!enabled || t == null || mc.player == null || mc.level == null || mc.options.hideGui || mc.options.renderDebug || mc.screen != null
                || !event.getOverlay().id().getPath().equals("hotbar")) return;
        GuiGraphics g = event.getGuiGraphics();
        double dx = t.at().getX() + 0.5D - mc.player.getX(), dz = t.at().getZ() + 0.5D - mc.player.getZ();
        int distance = (int) Math.sqrt(dx * dx + dz * dz);
        if (t.place() > 0 && distance >= 3) mark(g, mc, t, distance);
        text(g, mc, t, distance, dx, dz);
    }

    private static void text(GuiGraphics g, Minecraft mc, StoryTrack.TrackPacket t, int distance, double dx, double dz) {
        Font font = mc.font;
        int w = Math.min(W, g.guiWidth() / 3), x = g.guiWidth() - w - 8;
        boolean icons = mc.player.getActiveEffects().stream().anyMatch(net.minecraft.world.effect.MobEffectInstance::showIcon);
        int y = !icons ? 8 : mc.player.getActiveEffects().stream().anyMatch(e -> e.showIcon() && !e.getEffect().isBeneficial()) ? 58 : 32;   // under the status effects' icons
        List<FormattedCharSequence> title = font.split(StoryScreen.text(t.title()), w), goal = font.split(goal(t.goal()), w);
        int h = title.size() * 10 + 5 + goal.size() * 10 + t.counts().size() * 10 + (t.place() > 0 ? 13 : 2);
        for (int i = 0; i < 24; i++) g.fill(x - 30 + i, y - 4, x - 29 + i, y + h, (int) (0x78 * i / 24.0F) << 24 | 0x0C0A08);   // a shade that fades in from the left
        g.fill(x - 6, y - 4, g.guiWidth(), y + h, 0x780C0A08);
        for (FormattedCharSequence line : title) {
            g.drawString(font, line, x, y, GOLD, true);
            y += 10;
        }
        g.fill(x, y, x + w, y + 1, 0x90D9B66C);
        y += 4;
        float glow = Mth.clamp(1.0F - (System.currentTimeMillis() - changed) / 2500.0F, 0.0F, 1.0F);
        for (FormattedCharSequence line : goal) {
            g.drawString(font, line, x, y, 0xFF000000 | net.minecraft.util.FastColor.ARGB32.lerp(glow, TEXT, 0xFFFFD24A) & 0xFFFFFF, true);
            y += 10;
        }
        for (String c : t.counts()) {
            g.drawString(font, count(c), x, y, countColor(c), true);
            y += 10;
        }
        if (t.place() == 0) return;
        // Minecraft's yaw: 0 looks south (+z), 90 west; the goal's yaw the same way, then relative to where the player looks
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
        if (distance >= 3) arrow(g, x + 5, y + 5, turn, 0.6F);
        g.drawString(font, distance < 3 ? ModText.text("story.way.here") : ModText.text("story.way.dist", distance), distance < 3 ? x : x + 14, y + 1, GOLD, true);
    }

    /** The mark over the goal, or at the screen's edge when the goal is behind or beside him. */
    private static void mark(GuiGraphics g, Minecraft mc, StoryTrack.TrackPacket t, int distance) {
        BlockPos at = t.at();
        double y = at.getY() + 2.6D;
        if (t.place() == 1) y = mc.level.hasChunkAt(at) ? mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) + 2.6D : eye.y;
        else if (distance > 160) y = eye.y + (y - eye.y) * 160 / distance;   // far off: near the horizon, not high in the sky
        Vector4f v = new Vector4f((float) (at.getX() + 0.5D - eye.x), (float) (y - eye.y), (float) (at.getZ() + 0.5D - eye.z), 1.0F).mul(VIEW);
        float w = Math.max(0.0001F, Math.abs(v.w)), sx = v.x / w, sy = -v.y / w;
        boolean seen = v.w > 0 && Math.abs(sx) < 0.92F && Math.abs(sy) < 0.80F && (1 - sy) / 2 * g.guiHeight() > 102;
        if (!seen) {   // to the edge on its side
            if (v.w <= 0) sy = Math.abs(sy) + 0.2F;
            float over = Math.max(Math.abs(sx) / 0.92F, Math.abs(sy) / 0.66F);
            if (over < 0.0001F) over = 1;
            sx /= over;
            sy /= over;
        }
        int px = (int) ((sx + 1) / 2 * g.guiWidth()), py = Math.min((int) ((sy + 1) / 2 * g.guiHeight()), g.guiHeight() - 102);   // clear of the hotbar and the line above it
        if (seen) {
            for (int i = 0; i <= 6; i++) {   // a gold diamond with a dark edge and heart
                int r = i <= 3 ? i : 6 - i;
                g.fill(px - r - 1, py - 4 + i, px + r + 2, py - 2 + i, 0xD0181008);
            }
            for (int i = 0; i <= 6; i++) {
                int r = i <= 3 ? i : 6 - i;
                g.fill(px - r, py - 3 + i, px + r + 1, py - 2 + i, r == 0 || i == 3 ? 0xFFFFE9B0 : GOLD);
            }
            g.fill(px, py, px + 1, py + 1, 0xFF7A4A12);
        } else arrow(g, px, py, (float) Math.toDegrees(Math.atan2(sx * g.guiWidth(), -sy * g.guiHeight())), 1.0F);
        Component far = ModText.text("story.way.dist", distance);
        int fw = mc.font.width(far), fx = Mth.clamp(px - fw / 2, 4, g.guiWidth() - fw - 4);
        g.drawString(mc.font, far, fx, py + 8, TEXT, true);
    }

    /** An arrow head turned clockwise from straight up. */
    private static void arrow(GuiGraphics g, int x, int y, float turn, float scale) {
        g.pose().pushPose();
        g.pose().translate(x + 0.5F, y + 0.5F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(scale, scale, 1);
        for (int i = 0; i < 12; i++) g.fill(-i / 3 - 1, -8 + i, i / 3 + 2, -6 + i, 0xD0181008);   // slim, so its point reads at every angle
        for (int i = 0; i < 11; i++) g.fill(-i / 3, -7 + i, i / 3 + 1, -6 + i, GOLD);
        g.fill(0, 2, 1, 4, 0xFF7A4A12);
        g.pose().popPose();
    }
}
