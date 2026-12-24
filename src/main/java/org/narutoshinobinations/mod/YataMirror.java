package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Itachi's Yata mirror, raised: nothing from the front gets past it, and what flies at it flies back. */
final class YataMirror {
    /** Chakra: while it is up, and one for each point of damage it stops, at most so much for one blow. */
    static final int PER_SECOND = 60, MOST = 1500;
    /** Degrees to each side of where he looks. */
    private static final double FRONT = 85;

    private YataMirror() {}

    static boolean before(ServerPlayer p, Vec3 from) {
        double x = from.x - p.getX(), z = from.z - p.getZ();
        return Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-x, z)) - p.getYRot())) <= FRONT;
    }

    static boolean turnsAway(ServerPlayer p, DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (from == null && source.getEntity() != null) from = source.getEntity().position();
        if (from == null || !AvatarCombatManager.mirrorUp(p) || !before(p, from)
                || !PlayerSkillData.consumeChakra(p, Mth.clamp(Mth.ceil(amount), 1, MOST))) return false;
        SusanooEntity giant = SusanooManager.entity(p);
        giant.flashShield();
        AvatarSounds.mirror(p.serverLevel(), p.position().add(0, giant.getBbHeight() * 0.6, 0));
        if (source.getDirectEntity() instanceof LivingEntity near && near == source.getEntity()) {
            near.knockback(1.6, p.getX() - near.getX(), p.getZ() - near.getZ());
            near.hurtMarked = true;
        }
        return true;
    }

    /** What flies at him from the front is sent back before it lands. A tailed beast bomb is not: that has its own rules (SusanooManager.takeBomb). */
    static void tick(ServerPlayer p) {
        SusanooEntity giant = SusanooManager.entity(p);
        AABB near = giant.getBoundingBox().inflate(3);
        for (Entity e : p.serverLevel().getEntities(p, near, e -> e instanceof Projectile || e instanceof AbstractJutsuProjectileEntity)) {
            Vec3 speed = e.getDeltaMovement(), to = giant.getBoundingBox().getCenter().subtract(e.position());
            if (e instanceof BijuuBombEntity || speed.lengthSqr() < 0.01 || speed.dot(to) <= 0 || !before(p, e.position())) continue;
            if ((e instanceof Projectile a ? a.getOwner() : ((AbstractJutsuProjectileEntity) e).getOwnerEntity()) == p) continue;
            if (e instanceof Projectile a) {
                a.setOwner(p);
                a.setDeltaMovement(speed.scale(-1));
            } else ((AbstractJutsuProjectileEntity) e).turnBack(p);
            if (e instanceof net.minecraft.world.entity.projectile.AbstractHurtingProjectile fire) {   // these fly by their own push
                fire.xPower = -fire.xPower;
                fire.yPower = -fire.yPower;
                fire.zPower = -fire.zPower;
            }
            e.hurtMarked = true;
            AvatarSounds.mirror(p.serverLevel(), e.position());
        }
    }
}
