package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class NpcCloneArmy {
    private static final int CAP = 15;
    private static final int CLOUD = 169;
    private final NpcMoveController controller;
    private final List<Clone> clones = new ArrayList<>();
    private long startedAt;
    private long nextAttempt;
    private int wave;
    private int requested;
    private float damage;
    private NpcMoveController.ComboToken token;

    private static final class Clone {
        final NarutoNpcEntity npc;
        final long expires;
        final float damage;
        final NpcMoveController.ComboToken token;
        final boolean decoy;
        long armedUntil = -1;

        Clone(NarutoNpcEntity npc, long expires, float damage, NpcMoveController.ComboToken token, boolean decoy) {
            this.npc = npc;
            this.expires = expires;
            this.damage = damage;
            this.token = token;
            this.decoy = decoy;
        }
    }

    NpcCloneArmy(NpcMoveController controller) { this.controller = controller; }

    public boolean start(NarutoNpcVariant variant, float damage) { return start(variant, 12, damage); }

    public boolean start(NarutoNpcVariant variant, int count, float damage) {
        if (requested != 0 || controller.castId() == 0 || !controller.validEncounter()
                || count < 10 || count > CAP || !Float.isFinite(damage) || damage <= 0) return false;
        this.variant = variant;
        this.damage = damage;
        token = controller.token();
        requested = count;
        startedAt = controller.now();
        wave = 0;
        spawnWave();
        return true;
    }

    private NarutoNpcVariant variant;

    void spawnCrowDecoy(Vec3 desired) {
        if (clones.size() >= CAP || !controller.validEncounter()) return;
        NarutoNpcEntity owner = controller.owner();
        NarutoNpcEntity npc = placeClone(owner.getVariant(), desired, 0, 55, true);
        if (npc != null) clones.add(new Clone(npc, controller.now() + 55, 0, null, true));
    }

    void tick() {
        if (requested == 0 && clones.isEmpty()) return;
        if (!controller.validEncounter()) {
            clear();
            return;
        }
        long now = controller.now();
        for (Clone clone : List.copyOf(clones)) {
            if (now >= clone.expires || !clone.npc.isAlive()) poof(clone.npc);
        }
        if (requested != 0 && now >= startedAt + 10L * wave) spawnWave();
        int armed = armedCount();
        LivingEntity target = controller.target();
        for (Clone clone : List.copyOf(clones)) {
            if (!controller.validEncounter()) break;
            NarutoNpcEntity npc = clone.npc;
            if (clone.decoy) {
                npc.faceMove(target.getEyePosition().subtract(npc.getEyePosition()).normalize());
                continue;
            }
            npc.getLookControl().setLookAt(target, 35, 30);
            if (clone.armedUntil >= 0) {
                npc.holdMoveAction();
                if (now >= clone.armedUntil && now >= nextAttempt) {
                    nextAttempt = now + 4;
                    if (npc.distanceToSqr(target) <= 2.1 * 2.1 && NpcCombatHit.eyes(npc, target)) {
                        NpcCombatHit.damage(controller, clone.token, target, clone.damage);
                    }
                    poof(npc);
                }
            } else if (armed < 3 && npc.distanceToSqr(target) <= 36 && NpcCombatHit.eyes(npc, target)) {
                clone.armedUntil = now + 10;
                npc.holdMoveAction();
                npc.publishCombatMove("clone_kick", NpcMoveController.Stage.WINDUP, now, 10);
                armed++;
            } else {
                npc.getNavigation().moveTo(target, 1.25);
            }
        }
    }

    private void spawnWave() {
        int count = requested / 3 + (wave < requested % 3 ? 1 : 0);
        NarutoNpcEntity owner = controller.owner();
        for (int i = 0; i < count && clones.size() < CAP; i++) {
            for (int attempt = 0; attempt < 8; attempt++) {
                double angle = owner.getRandom().nextDouble() * Math.PI * 2;
                double distance = 2.3 + owner.getRandom().nextDouble() * 2.4;
                Vec3 desired = owner.position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
                NarutoNpcEntity npc = placeClone(variant, desired, damage, 160, false);
                if (npc != null) {
                    clones.add(new Clone(npc, controller.now() + 160, damage, token, false));
                    cloud(npc.position());
                    break;
                }
            }
        }
        if (++wave == 3) {
            requested = 0;
            token = null;
        }
    }

    private NarutoNpcEntity placeClone(NarutoNpcVariant variant, Vec3 desired, float damage, int lifetime, boolean decoy) {
        NarutoNpcEntity owner = controller.owner();
        if (!(owner.getType().create(controller.level()) instanceof NarutoNpcEntity npc)) return null;
        npc.setVariant(variant);
        npc.setPos(owner.getX(), owner.getY(), owner.getZ());
        Vec3 safe = NpcCombatMotion.findLanding(controller.level(), npc, desired, 5);
        if (safe == null || safe.distanceToSqr(owner.position()) < 4) return null;
        npc.setPos(safe.x, safe.y, safe.z);
        npc.configureShadowClone(owner, controller.target(), damage, lifetime);
        npc.setFrameworkArmy(this);
        if (decoy) npc.setNoAi(true);
        return controller.level().addFreshEntity(npc) ? npc : null;
    }

    private void cloud(Vec3 feet) {
        controller.visual(CLOUD, NpcCombatMove.Shape.CLOUD, feet.add(0, 0.65, 0), new Vec3(0, 0, 1),
                new Vec3(0.9, 0.7, 0.9), 8, false);
    }

    void poof(NarutoNpcEntity npc) {
        for (Clone clone : List.copyOf(clones)) {
            if (clone.npc != npc) continue;
            clones.remove(clone);
            if (npc.isRemoved()) return;
            if (controller.validEncounter()) {
                if (clone.decoy) {
                    controller.visual(CLOUD, NpcCombatMove.Shape.CROWS, npc.position().add(0, 0.8, 0),
                            new Vec3(0, 0, 1), new Vec3(3.1, 2.1, 3.1), 18, false);
                    controller.sound(npc.position(), net.minecraft.sounds.SoundEvents.BAT_TAKEOFF, 0.75F, 0.65F);
                } else {
                    cloud(npc.position());
                }
            }
            npc.discard();
            return;
        }
    }

    void removed(NarutoNpcEntity npc) { clones.removeIf(clone -> clone.npc == npc); }

    void clear() {
        requested = 0;
        token = null;
        for (Clone clone : List.copyOf(clones)) clone.npc.discard();
        clones.clear();
        nextAttempt = 0;
    }

    int size() { return clones.size(); }
    int armedCount() { return (int) clones.stream().filter(clone -> clone.armedUntil >= 0).count(); }
}
