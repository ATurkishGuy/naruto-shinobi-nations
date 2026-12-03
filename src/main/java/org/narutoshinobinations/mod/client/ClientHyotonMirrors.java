package org.narutoshinobinations.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.HyotonManager;
import org.narutoshinobinations.mod.JutsuModelEntity;
import org.narutoshinobinations.mod.ModNetworking;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;
import org.narutoshinobinations.mod.ServerboundHyotonMirrorPacket;

/**
 * Demonic Ice Mirrors from the caster's side: while they stand in a mirror (one shows their reflection), Ctrl+right-click
 * jumps to the mirror they look at and left-click throws senbon. The mirror they would jump to is drawn highlighted.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientHyotonMirrors {
    private ClientHyotonMirrors() {
    }

    /** Is the local player inside a mirror dome of their own (standing in one of its mirrors)? */
    public static boolean inMirror() {
        return current() != null;
    }

    /** The mirror of their own dome the local player stands in, or null. */
    private static JutsuModelEntity current() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        JutsuModelEntity best = null;
        for (JutsuModelEntity mirror : mc.level.getEntitiesOfClass(JutsuModelEntity.class, mc.player.getBoundingBox().inflate(3),
                e -> e.kind().equals(HyotonManager.MIRROR) && e.looksLike() == mc.player)) {
            if (best == null || mirror.distanceToSqr(mc.player) < best.distanceToSqr(mc.player)) best = mirror;
        }
        return best;
    }

    /** The mirror a Ctrl+right-click would jump to (same rule as the server), or null. */
    public static JutsuModelEntity aimed() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        JutsuModelEntity best = null, in = current();
        double bestDot = 0.55;
        for (JutsuModelEntity mirror : mc.level.getEntitiesOfClass(JutsuModelEntity.class, new AABB(eye, eye).inflate(24),
                e -> e.kind().equals(HyotonManager.MIRROR) && e != in)) {
            double dot = look.dot(mirror.position().add(0, 1.2, 0).subtract(eye).normalize());
            if (dot > bestDot) {
                bestDot = dot;
                best = mirror;
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || !inMirror()) return;
        if (event.isAttack()) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundHyotonMirrorPacket((byte) 1));
        } else if (event.isUseItem() && mc.options.keySprint.isDown()) {
            ModNetworking.CHANNEL.sendToServer(new ServerboundHyotonMirrorPacket((byte) 0));
        } else {
            return;
        }
        event.setSwingHand(event.isAttack());
        event.setCanceled(true);
    }
}
