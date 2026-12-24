package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What leaves a Susanoo's left hand: the arrow (through everyone, bursts on the ground) and the Kamui shuriken (through everyone and everything). */
final class SusanooShot {
    static final int ARROW_COST = 1200, SHURIKEN_COST = 1500, ARROW_SPEED = 8, SHURIKEN_SPEED = 4;
    private static final int ARROW_RANGE = 160, SHURIKEN_RANGE = 112;
    /** By stage: the least it does, and how wide the arrow bursts. */
    private static final float[] DAMAGE = {0, 0, 0, 400, 550, 750, 950};
    private static final int[] BURST = {0, 0, 0, 5, 6, 8, 16};
    private static final List<SusanooShot> SHOTS = new ArrayList<>();
    private final ServerPlayer owner;
    private final boolean arrow;
    /** With Amaterasu on it. */
    private final boolean burning;
    private final String user;
    private final int stage;
    private final float damage;
    private final double half;
    private final long action;
    private final Vec3 way;
    private final JutsuModelEntity shown;
    private final Set<UUID> hit = new HashSet<>();
    private Vec3 at;
    private int run;

    private SusanooShot(ServerPlayer owner, SusanooEntity giant, boolean arrow, Vec3 from, Vec3 way, long action) {
        this.owner = owner;
        this.arrow = arrow;
        burning = arrow && giant.burning();
        this.way = way;
        this.action = action;
        at = from;
        stage = giant.stage();
        user = giant.variant();
        damage = damage(owner, stage);
        half = giant.getBbHeight() * (arrow ? 0.05 : 0.24);
        int speed = arrow ? ARROW_SPEED : SHURIKEN_SPEED;
        shown = JutsuModelEntity.flying(owner.serverLevel(), "ots_shot_" + (burning ? "firearrow" : arrow ? "arrow" : "shuriken") + "_" + stage + "_" + user, from, way.scale(speed),
                giant.getBbHeight() / 8, (arrow ? ARROW_RANGE : SHURIKEN_RANGE) / speed);
    }

    /** More than the sword's finisher (1.6 of a blow), less than the mountain cut. */
    static float damage(ServerPlayer owner, int stage) {
        return Math.min(SusanooCut.DAMAGE - 50, Math.max(DAMAGE[stage], AvatarCombatManager.damage(owner, stage, false) * 2));
    }

    static void launch(ServerPlayer owner, SusanooEntity giant, boolean arrow, long action) {
        int stage = giant.stage();
        ServerLevel level = owner.serverLevel();
        Vec3 from = AvatarKinematics.fist(giant, owner, stage, false, false, arrow ? "bow" : "throw", arrow ? AvatarCombatRules.BOW_RELEASE : AvatarCombatRules.THROW_RELEASE);
        // from the hand to what the crosshair is on
        Vec3 eye = AvatarCombatManager.aimOrigin(giant, owner, stage, false), look = owner.getLookAngle(), end = eye.add(look.scale(ARROW_RANGE));
        var block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        for (LivingEntity target : AvatarCombatManager.enemies(owner, new AABB(eye, end).inflate(1))) {
            var met = AvatarCombatManager.body(target).inflate(0.5).clip(eye, end);
            if (met.isPresent()) end = met.get();
        }
        // what is nearer than the hand would turn the shot round: then straight along the look
        Vec3 way = end.subtract(from).dot(look) > giant.getBbHeight() * 0.3 ? end.subtract(from).normalize() : look;
        if (arrow && stage == 6 && giant.variant().equals("indra")) {
            OtsutsukiTechniques.looseArrow(owner, from, way);
            return;
        }
        SHOTS.add(new SusanooShot(owner, giant, arrow, from, way, action));
        AvatarSounds.shot(level, from, arrow);
    }

    static void tick(ServerLevel level) {
        for (SusanooShot shot : new ArrayList<>(SHOTS)) {
            if (shot.owner.level() != level && !shot.owner.isRemoved()) continue;
            if (shot.owner.isRemoved() || !shot.owner.isAlive() || shot.fly(level)) {
                shot.shown.discard();
                SHOTS.remove(shot);
            }
        }
    }

    /** One tick on; true when it is over. */
    private boolean fly(ServerLevel level) {
        int speed = arrow ? ARROW_SPEED : SHURIKEN_SPEED;
        Vec3 to = at.add(way.scale(speed));
        boolean ends = (run += speed) >= (arrow ? ARROW_RANGE : SHURIKEN_RANGE);
        if (arrow) {
            var block = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (block.getType() != HitResult.Type.MISS) {
                to = block.getLocation();
                ends = true;
            }
        }
        for (LivingEntity target : AvatarCombatManager.enemies(owner, new AABB(at, to).inflate(half))) {
            AABB wide = AvatarCombatManager.body(target).inflate(half);
            if (!wide.contains(at) && wide.clip(at, to).isEmpty() || !hit.add(target.getUUID())) continue;
            target.invulnerableTime = 0;
            AvatarCombatManager.strike(owner, target, damage, way, false);
            AvatarSounds.hit(level, target.getBoundingBox().getCenter(), true, false);
            if (!arrow && target.isAlive() && !OtsutsukiTechniques.great(target)) KamuiJutsuManager.carryOff(owner, target);
        }
        at = to;
        if (ends && arrow) burst(level);
        return ends;
    }

    private void burst(ServerLevel level) {
        int radius = BURST[stage];
        JutsuModelEntity.at(level, "ots_blast_" + (burning ? "black" : user), at, radius, 20);
        AvatarSounds.ground(level, at, false);
        for (LivingEntity target : AvatarCombatManager.enemies(owner, new AABB(at, at).inflate(radius))) {
            Vec3 out = AvatarCombatManager.body(target).getCenter().subtract(at);
            if (out.length() <= radius && hit.add(target.getUUID())) AvatarCombatManager.strike(owner, target, damage / 2, out, false);
        }
        if (PerformanceSettings.get(level.getServer()).value(PerformanceSettings.MOUNTAIN_CUT) == 1) AvatarImpactQueue.crater(level, owner, at, radius, action);
        if (!burning) return;
        Vec3 middle = at;
        int wide = radius / 2;
        KinshikiCombo.later(owner, 30, () -> {   // once the bowl is dug
            for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) {
                if (x * x + z * z > wide * wide) continue;
                Vec3 column = middle.add(x, 1, z), floor = OtsutsukiTechniques.ground(owner, column, wide);
                if (floor != column) AmaterasuManager.placeFire(level, net.minecraft.core.BlockPos.containing(floor.add(0, 0.1, 0)), owner.getUUID());
            }
        });
    }

    static void stop() {
        SHOTS.clear();
    }
}
