package org.narutoshinobinations.mod.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class ClientDisguiseData {
    public record State(byte mode, int blockStateId, int targetEntityId, String targetType) {}
    private static final Map<Integer, State> STATES = new ConcurrentHashMap<>();
    private static final Map<Integer, Entity> FALLBACKS = new ConcurrentHashMap<>();
    private ClientDisguiseData() {}
    public static void update(int entityId, byte mode, int blockStateId, int targetEntityId, String targetType) {
        FALLBACKS.remove(entityId);
        if (mode == 0) STATES.remove(entityId);
        else STATES.put(entityId, new State(mode, blockStateId, targetEntityId, targetType));
    }
    public static State get(int entityId) { return STATES.get(entityId); }
    public static Entity renderEntity(int ownerId, Player owner, ClientLevel level) {
        State state = STATES.get(ownerId);
        if (state == null || state.mode != 2) return null;
        Entity render = FALLBACKS.get(ownerId);
        if (render == null) {
            Entity live = level.getEntity(state.targetEntityId);
            render = EntityType.byString(state.targetType).map(type -> type.create(level)).orElse(null);
            if (render != null && live != null) {
                // Preserve sheep colour, NPC variant/skin and other visual NBT without rendering the
                // real target whose AI continues to turn and walk independently elsewhere.
                try {
                    render.load(live.saveWithoutId(new CompoundTag()));
                } catch (RuntimeException ignored) {
                    // The type-created visual fallback is still safer than mutating the live entity.
                }
            }
            if (render != null) FALLBACKS.put(ownerId, render);
            else render = live;
        }
        if (render != null) copyPlayerAnimation(owner, render);
        return render;
    }

    private static void copyPlayerAnimation(Player owner, Entity render) {
        int previousTick = render.tickCount;
        render.tickCount = owner.tickCount;
        render.setYRot(owner.getYRot());
        render.setXRot(owner.getXRot());
        render.yRotO = owner.yRotO;
        render.xRotO = owner.xRotO;
        render.setPose(owner.getPose());
        render.setOnGround(owner.onGround());
        render.setShiftKeyDown(owner.isShiftKeyDown());
        render.setSprinting(owner.isSprinting());
        render.setSwimming(owner.isSwimming());
        render.setDeltaMovement(owner.getDeltaMovement());

        if (render instanceof LivingEntity living) {
            living.yBodyRot = owner.yBodyRot;
            living.yBodyRotO = owner.yBodyRotO;
            living.yHeadRot = owner.yHeadRot;
            living.yHeadRotO = owner.yHeadRotO;
            living.attackAnim = owner.attackAnim;
            if (previousTick != owner.tickCount) {
                living.walkAnimation.update(owner.walkAnimation.speed(), 1.0F);
            } else {
                living.walkAnimation.setSpeed(owner.walkAnimation.speed());
            }
        }
    }
    public static void clear() { STATES.clear(); FALLBACKS.clear(); }
}
