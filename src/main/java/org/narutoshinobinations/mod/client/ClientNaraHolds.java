package org.narutoshinobinations.mod.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.narutoshinobinations.mod.NaraClanJutsuManager;
import org.narutoshinobinations.mod.NaraShadowEntity;
import org.narutoshinobinations.mod.NarutoShinobiNationsMod;

/**
 * Keeps everything a Nara shadow holds glued to its caster on screen. Left alone, a held mob or player slides
 * after server updates that arrive a tick or more late and trails a running caster; instead each client tick
 * puts it at the caster's own position plus where it stood relative to them on the server, the same trick as
 * the Six Paths orbs anchored to their owner. The local player is left alone: their camera is their own.
 */
@Mod.EventBusSubscriber(modid = NarutoShinobiNationsMod.MOD_ID, value = Dist.CLIENT)
public final class ClientNaraHolds {
    /** Where each held entity was put last tick, so the frame between ticks interpolates from there. */
    private static final Map<Integer, Vec3> PLACED = new HashMap<>();

    private ClientNaraHolds() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            PLACED.clear();
            return;
        }
        Map<Integer, Vec3> placed = new HashMap<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof NaraShadowEntity shadow)) continue;
            Entity owner = minecraft.level.getEntity(shadow.ownerId());
            if (owner == null) continue;
            int[] ids = shadow.targetIds();
            List<Vec3> offsets = shadow.offsets();
            // how far the caster has gone since the server took the offsets, replayed the way the held one
            // copies it: the same step in the circle, mirrored face to face by Shadow Imitation
            Vec3 since = owner.position().subtract(shadow.ownerAt());
            Vec3 step = NaraClanJutsuManager.mirroredStep(new Vec3(since.x, 0, since.z), 0.0F, shadow.turn());
            Vec3 shift = new Vec3(step.x, since.y, step.z);
            for (int i = 0; i < ids.length && i < offsets.size(); i++) {
                Entity target = minecraft.level.getEntity(ids[i]);
                if (target == null || target == minecraft.player) continue;
                Vec3 at = shadow.ownerAt().add(offsets.get(i)).add(shift);
                Vec3 before = PLACED.getOrDefault(ids[i], target.position());
                target.setPos(at);
                target.xo = target.xOld = before.x;
                target.yo = target.yOld = before.y;
                target.zo = target.zOld = before.z;
                placed.put(ids[i], at);
            }
        }
        PLACED.clear();
        PLACED.putAll(placed);
    }
}
