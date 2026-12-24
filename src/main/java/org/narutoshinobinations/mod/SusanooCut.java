package org.narutoshinobinations.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The complete body's mountain cut: a standing blade of chakra that runs 150 blocks ahead, splitting land and whoever is on its line. */
final class SusanooCut {
    static final int LENGTH = 150, SPEED = 5, COST = 2500;
    static final float DAMAGE = 1200;
    /** How far it reaches under and over the giant's feet, and to each side. */
    static final int BELOW = 12, ABOVE = 74;
    static final double HALF = 2.5;
    private static final int START = 14;
    private static final List<SusanooCut> CUTS = new ArrayList<>();
    private final ServerPlayer owner;
    private final Vec3 from, way;
    private final Set<UUID> hit = new HashSet<>();
    private int run;

    private SusanooCut(ServerPlayer owner, Vec3 from, Vec3 way) {
        this.owner = owner;
        this.from = from;
        this.way = way;
    }

    static void launch(ServerPlayer owner, String variant, long action) {
        // steeper than this it would only dig a well before his own feet
        Vec3 way = Vec3.directionFromRotation(Mth.clamp(owner.getXRot(), -30, 30), owner.getYRot());
        way = way.scale(1 / way.horizontalDistance());
        SusanooCut cut = new SusanooCut(owner, owner.position().add(way.scale(START)), way);
        CUTS.add(cut);
        ServerLevel level = owner.serverLevel();
        JutsuModelEntity.flying(level, "ots_cut_" + variant, cut.from.add(0, (ABOVE - BELOW) / 2.0, 0), way.scale(SPEED), (ABOVE + BELOW) / 2F, LENGTH / SPEED);
        if (PerformanceSettings.get(level.getServer()).value(PerformanceSettings.MOUNTAIN_CUT) == 1) AvatarImpactQueue.cut(level, owner, cut.from, way, action);
        AvatarSounds.cut(level, owner.position().add(0, 40, 0));
    }

    static void tick(ServerLevel level) {
        for (var i = CUTS.iterator(); i.hasNext(); ) {
            SusanooCut cut = i.next();
            if (cut.owner.level() != level) {
                if (cut.owner.isRemoved()) i.remove();
                continue;
            }
            Vec3 a = cut.from.add(cut.way.scale(cut.run)), b = cut.from.add(cut.way.scale(cut.run += SPEED));
            for (var target : AvatarCombatManager.enemies(cut.owner, new AABB(a, b).inflate(HALF).expandTowards(0, ABOVE, 0).expandTowards(0, -BELOW, 0))) {
                AABB box = AvatarCombatManager.body(target);
                Vec3 to = box.getCenter().subtract(cut.from);
                double off = Math.abs(to.x * -cut.way.z + to.z * cut.way.x);
                if (off <= HALF + box.getXsize() / 2 && cut.hit.add(target.getUUID())) AvatarCombatManager.strike(cut.owner, target, DAMAGE, cut.way, false);
            }
            if (cut.run >= LENGTH || !cut.owner.isAlive()) i.remove();
        }
    }

    static void stop() {
        CUTS.clear();
    }
}
